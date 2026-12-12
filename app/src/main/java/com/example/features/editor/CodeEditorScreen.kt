package com.example.features.editor

import android.webkit.WebView
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.prefs.AppPreferencesState
import com.example.core.prefs.EditorThemeOption
import com.example.data.local.CodeFileEntity
import com.example.data.local.SnippetEntity
import com.example.data.remote.ExecutionResult
import com.example.domain.SyntaxHighlighter
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay

val SUPPORTED_EDITOR_LANGUAGES = listOf(
    "HTML", "CSS", "JavaScript", "TypeScript", "Python",
    "Java", "Kotlin", "C", "C++", "Rust", "Go", "PHP",
    "SQL", "JSON", "Markdown", "YAML"
)

private val CODE_SNIPPET_TEMPLATES = listOf(
    "Kotlin Main" to "fun main() {\n    println(\"Hello, DevPocket!\")\n}\n",
    "Python Function" to "def solve(items):\n    return [x for x in items]\n",
    "HTML5 Starter" to "<!DOCTYPE html>\n<html>\n<body>\n  <h1>Hello World</h1>\n</body>\n</html>\n",
    "SQL Query" to "SELECT id, name\nFROM users\nWHERE active = 1\nORDER BY id DESC;\n",
    "JSON Object" to "{\n  \"name\": \"DevPocket\",\n  \"version\": 1\n}\n"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeEditorScreen(
    files: List<CodeFileEntity>,
    activeFileId: String?,
    snippets: List<SnippetEntity>,
    prefs: AppPreferencesState,
    isRunning: Boolean,
    runOutput: ExecutionResult?,
    runError: String?,
    isRunnableLanguage: (String) -> Boolean,
    onSelectFile: (String) -> Unit,
    onCloseTab: (CodeFileEntity) -> Unit,
    onCreateFile: (name: String, language: String, content: String) -> Unit,
    onUpdateContent: (CodeFileEntity, String) -> Unit,
    onUpdateMeta: (CodeFileEntity, String, String) -> Unit,
    onDeleteFile: (String) -> Unit,
    onRunCode: (language: String, code: String) -> Unit,
    onClearRunOutput: () -> Unit,
    onChangeFontSize: (Int) -> Unit,
    onChangeEditorTheme: (EditorThemeOption) -> Unit
) {
    val activeFile = remember(files, activeFileId) {
        files.firstOrNull { it.id == activeFileId } ?: files.firstOrNull { it.isOpenInTab } ?: files.firstOrNull()
    }
    val openTabs = remember(files) {
        val tabs = files.filter { it.isOpenInTab }
        if (tabs.isEmpty() && activeFile != null) listOf(activeFile) else tabs
    }

    var textFieldValue by remember(activeFile?.id) {
        mutableStateOf(TextFieldValue(activeFile?.content.orEmpty()))
    }
    LaunchedEffect(activeFile?.id, activeFile?.content) {
        if (activeFile != null && activeFile.content != textFieldValue.text) {
            textFieldValue = TextFieldValue(activeFile.content)
        }
    }

    // Auto-save debounce
    LaunchedEffect(textFieldValue.text, activeFile?.id, prefs.autoSaveEditor) {
        if (prefs.autoSaveEditor && activeFile != null && textFieldValue.text != activeFile.content) {
            delay(500)
            onUpdateContent(activeFile, textFieldValue.text)
        }
    }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var showExplorerSheet by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showFindReplace by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showSnippetPicker by remember { mutableStateOf(false) }
    var showLanguageMenu by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }

    val (editorBg, lineNumBg, palette) = remember(prefs.editorTheme) {
        when (prefs.editorTheme) {
            EditorThemeOption.MIDNIGHT_NAVY -> Triple(Color(0xFF0A0F1C), Color(0xFF0F172A), SyntaxHighlighter.DarkPalette)
            EditorThemeOption.MONOKAI_PRO -> Triple(Color(0xFF272822), Color(0xFF1E1F1C), SyntaxHighlighter.MonokaiPalette)
            EditorThemeOption.DRACULA -> Triple(Color(0xFF282A36), Color(0xFF21222C), SyntaxHighlighter.DraculaPalette)
            EditorThemeOption.GITHUB_LIGHT -> Triple(Color(0xFFF8FAFC), Color(0xFFE2E8F0), SyntaxHighlighter.LightPalette)
        }
    }

    val visualTransformation = remember(activeFile?.language, palette) {
        val lang = activeFile?.language ?: "Kotlin"
        VisualTransformation { text ->
            TransformedText(
                SyntaxHighlighter.highlight(text.text, lang, palette),
                OffsetMapping.Identity
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Editor Action Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showExplorerSheet = true },
                            modifier = Modifier.testTag("editor_explorer_button")
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = "File Explorer")
                        }
                        IconButton(
                            onClick = { showNewFileDialog = true },
                            modifier = Modifier.testTag("editor_new_file_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "New File")
                        }
                        if (activeFile != null) {
                            Box {
                                TextButton(onClick = { showLanguageMenu = true }) {
                                    Text(activeFile.language, maxLines = 1)
                                }
                                DropdownMenu(
                                    expanded = showLanguageMenu,
                                    onDismissRequest = { showLanguageMenu = false }
                                ) {
                                    SUPPORTED_EDITOR_LANGUAGES.forEach { lang ->
                                        DropdownMenuItem(
                                            text = { Text(lang) },
                                            onClick = {
                                                onUpdateMeta(activeFile, activeFile.name, lang)
                                                showLanguageMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showFindReplace = !showFindReplace }) {
                            Icon(Icons.Default.Search, contentDescription = "Search and replace")
                        }
                        IconButton(onClick = { showSnippetPicker = true }) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = "Insert snippet")
                        }
                        if (activeFile != null) {
                            IconButton(onClick = {
                                onUpdateContent(activeFile, textFieldValue.text)
                                Toast.makeText(context, "Saved ${activeFile.name}", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.Save, contentDescription = "Save file")
                            }
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(textFieldValue.text))
                                Toast.makeText(context, "Code copied", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy code")
                            }
                        }
                        IconButton(onClick = { showSettingsDialog = true }) {
                            Icon(Icons.Default.Settings, contentDescription = "Editor settings")
                        }
                        if (activeFile != null && isRunnableLanguage(activeFile.language)) {
                            Button(
                                onClick = {
                                    onUpdateContent(activeFile, textFieldValue.text)
                                    onRunCode(activeFile.language, textFieldValue.text)
                                },
                                enabled = !isRunning,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("editor_run_button")
                            ) {
                                if (isRunning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Run")
                                }
                            }
                        }
                    }
                }

                // Multi-file Tabs Strip
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(openTabs, key = { it.id }) { tabFile ->
                        val selected = tabFile.id == activeFile?.id
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectFile(tabFile.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tabFile.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Close ${tabFile.name}",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onCloseTab(tabFile) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Find & Replace Bar
        if (showFindReplace && activeFile != null) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Find") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = replaceQuery,
                            onValueChange = { replaceQuery = it },
                            label = { Text("Replace") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val matchCount = remember(textFieldValue.text, searchQuery) {
                            if (searchQuery.isBlank()) 0
                            else Regex.escape(searchQuery).toRegex().findAll(textFieldValue.text).count()
                        }
                        Text("$matchCount match(es)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.CenterVertically))
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = {
                            if (searchQuery.isNotEmpty()) {
                                val updated = textFieldValue.text.replace(searchQuery, replaceQuery)
                                textFieldValue = TextFieldValue(updated)
                                onUpdateContent(activeFile, updated)
                            }
                        }) { Text("Replace All") }
                        TextButton(onClick = { showFindReplace = false }) { Text("Done") }
                    }
                }
            }
        }

        if (activeFile == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No file open", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { showNewFileDialog = true }) { Text("Create First File") }
                }
            }
        } else {
            // Line-numbered Code Surface
            val verticalScroll = rememberScrollState()
            val horizontalScroll = rememberScrollState()
            val linesCount = remember(textFieldValue.text) {
                textFieldValue.text.count { it == '\n' } + 1
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(editorBg)
                    .verticalScroll(verticalScroll)
            ) {
                // Line Numbers Gutter
                Column(
                    modifier = Modifier
                        .background(lineNumBg)
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    for (lineNum in 1..linesCount) {
                        Text(
                            text = lineNum.toString(),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = prefs.editorFontSizeSp.sp,
                            lineHeight = (prefs.editorFontSizeSp + 6).sp,
                            color = palette.comment
                        )
                    }
                }

                // Editable Code Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScroll)
                        .padding(12.dp)
                ) {
                    BasicTextField(
                        value = textFieldValue,
                        onValueChange = { next ->
                            textFieldValue = applyAutoIndentIfNewline(textFieldValue, next)
                        },
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = prefs.editorFontSizeSp.sp,
                            lineHeight = (prefs.editorFontSizeSp + 6).sp,
                            color = palette.defaultText
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        visualTransformation = visualTransformation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("code_editor_input")
                    )
                }
            }

            // Quick Coding Symbol Accessory Bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                val symbols = listOf("    ", "{", "}", "(", ")", "[", "]", "\"", ";", "=>", "=", ".")
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    symbols.forEach { sym ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.clickable {
                                val sel = textFieldValue.selection
                                val current = textFieldValue.text
                                val newText = current.replaceRange(sel.min, sel.max, sym)
                                val cursor = sel.min + sym.length
                                textFieldValue = TextFieldValue(newText, TextRange(cursor))
                            }
                        ) {
                            Text(
                                text = if (sym == "    ") "TAB" else sym,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // File Explorer Bottom Sheet
    if (showExplorerSheet) {
        ModalBottomSheet(onDismissRequest = { showExplorerSheet = false }) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Files & Recent Files", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = {
                        showExplorerSheet = false
                        showNewFileDialog = true
                    }) { Text("+ New File") }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(340.dp)) {
                    items(files, key = { it.id }) { file ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectFile(file.id)
                                    showExplorerSheet = false
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (file.id == activeFile?.id)
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${file.language} • ${file.content.lines().size} lines", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = {
                                    onSelectFile(file.id)
                                    showExplorerSheet = false
                                    showRenameDialog = true
                                }) {
                                    Icon(Icons.Default.DriveFileRenameOutline, contentDescription = "Rename ${file.name}")
                                }
                                IconButton(onClick = { onDeleteFile(file.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete ${file.name}", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Run Output Modal
    if (runOutput != null || runError != null) {
        ModalBottomSheet(onDismissRequest = onClearRunOutput) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(runOutput?.engineLabel ?: "Execution Error", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onClearRunOutput) { Text("Close") }
                }
                if (runError != null) {
                    Text(runError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                } else if (runOutput != null) {
                    if (runOutput.isPreviewHtml) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        settings.javaScriptEnabled = true
                                        settings.allowFileAccess = false
                                        settings.allowContentAccess = false
                                        loadDataWithBaseURL(null, runOutput.previewHtmlContent, "text/html", "UTF-8", null)
                                    }
                                },
                                update = { wv ->
                                    wv.loadDataWithBaseURL(null, runOutput.previewHtmlContent, "text/html", "UTF-8", null)
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        if (runOutput.stdout.isNotBlank()) {
                            Text("Output:", style = MaterialTheme.typography.labelLarge)
                            Surface(color = Color(0xFF0A0F1C), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = runOutput.stdout,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 13.sp,
                                    color = Color(0xFFE2E8F0),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                )
                            }
                        }
                        if (runOutput.stderr.isNotBlank()) {
                            Text("Errors:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                            Surface(color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = runOutput.stderr,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // New File Dialog
    if (showNewFileDialog) {
        var newName by remember { mutableStateOf("script.py") }
        var newLang by remember { mutableStateOf("Python") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("Create New File") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("File Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Language", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SUPPORTED_EDITOR_LANGUAGES) { lang ->
                            OutlinedButton(onClick = { newLang = lang }) {
                                Text(lang, fontWeight = if (lang == newLang) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateFile(newName, newLang, "")
                    showNewFileDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Rename Dialog
    if (showRenameDialog && activeFile != null) {
        var renameText by remember(activeFile.id) { mutableStateOf(activeFile.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename File") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("File Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateMeta(activeFile, renameText, activeFile.language)
                    showRenameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Snippet Picker Dialog
    if (showSnippetPicker && activeFile != null) {
        AlertDialog(
            onDismissRequest = { showSnippetPicker = false },
            title = { Text("Insert Code Snippet") },
            text = {
                LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CODE_SNIPPET_TEMPLATES) { (title, body) ->
                        ListRowItem(title = title, subtitle = "Template") {
                            val updated = textFieldValue.text + "\n" + body
                            textFieldValue = TextFieldValue(updated)
                            onUpdateContent(activeFile, updated)
                            showSnippetPicker = false
                        }
                    }
                    if (snippets.isNotEmpty()) {
                        item { HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp)) }
                        items(snippets) { snip ->
                            ListRowItem(title = snip.title, subtitle = snip.language) {
                                val updated = textFieldValue.text + "\n" + snip.code
                                textFieldValue = TextFieldValue(updated)
                                onUpdateContent(activeFile, updated)
                                showSnippetPicker = false
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSnippetPicker = false }) { Text("Close") }
            }
        )
    }

    // Editor Settings Dialog
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Editor Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Font Size: ${prefs.editorFontSizeSp} sp", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = prefs.editorFontSizeSp.toFloat(),
                        onValueChange = { onChangeFontSize(it.toInt()) },
                        valueRange = 11f..22f,
                        steps = 10
                    )
                    Text("Editor Theme", style = MaterialTheme.typography.titleSmall)
                    EditorThemeOption.entries.forEach { opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onChangeEditorTheme(opt) }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(opt.label)
                            if (prefs.editorTheme == opt) {
                                Text("Active", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun ListRowItem(title: String, subtitle: String, onClick: () -> Unit) {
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

private fun applyAutoIndentIfNewline(old: TextFieldValue, next: TextFieldValue): TextFieldValue {
    if (next.text.length == old.text.length + 1) {
        val insertedAt = next.selection.start - 1
        if (insertedAt >= 0 && next.text.getOrNull(insertedAt) == '\n') {
            val before = next.text.substring(0, insertedAt)
            val currentLine = before.substringAfterLast('\n')
            val indent = currentLine.takeWhile { it == ' ' || it == '\t' }
            val extra = if (currentLine.trimEnd().endsWith("{") || currentLine.trimEnd().endsWith(":")) "    " else ""
            val autoIndent = indent + extra
            if (autoIndent.isNotEmpty()) {
                val updated = next.text.substring(0, insertedAt + 1) + autoIndent + next.text.substring(insertedAt + 1)
                return TextFieldValue(updated, TextRange(insertedAt + 1 + autoIndent.length))
            }
        }
    }
    return next
}
