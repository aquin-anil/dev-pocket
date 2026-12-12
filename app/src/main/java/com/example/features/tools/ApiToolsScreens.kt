package com.example.features.tools

import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.remote.HttpExecutionResult
import com.example.domain.DevToolsEngine
import com.example.ui.components.StatusPill
import com.example.ui.components.SyntaxHighlightedCodeCard
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApiToolRouterScreen(
    tool: DevToolItem,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenTool: (String) -> Unit
) {
    when (tool.id) {
        "request_history" -> RequestHistoryScreen(viewModel, onBack)
        "api_collections" -> ApiCollectionsScreen(viewModel, onBack)
        "env_variables" -> EnvVariablesScreen(viewModel, onBack)
        "json_response_viewer", "api_response_formatter" -> ResponseFormatterScreen(tool, onBack)
        "header_viewer" -> HeaderViewerScreen(viewModel, onBack)
        else -> ApiTesterAndBuilderScreen(tool, viewModel, onBack, onOpenTool)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ApiTesterAndBuilderScreen(
    tool: DevToolItem,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenTool: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var method by remember { mutableStateOf("GET") }
    var url by remember { mutableStateOf("https://api.github.com/zen") }
    var headersText by remember { mutableStateOf("Accept: application/json\nUser-Agent: DevPocket") }
    var queryParamsText by remember { mutableStateOf("") }
    var requestBody by remember { mutableStateOf("") }
    var collectionName by remember { mutableStateOf("My APIs") }
    var requestName by remember { mutableStateOf("GitHub Zen") }
    var isLoading by remember { mutableStateOf(false) }
    var response by remember { mutableStateOf<HttpExecutionResult?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var responseTab by remember { mutableIntStateOf(0) }

    fun parseHeaders(): Map<String, String> {
        val map = linkedMapOf<String, String>()
        headersText.lines().forEach { line ->
            val idx = line.indexOf(':')
            if (idx > 0) {
                map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
            }
        }
        return map
    }

    fun buildFinalUrl(): String {
        val params = queryParamsText.lines().mapNotNull { line ->
            val parts = line.split("=", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank()) "${parts[0].trim()}=${parts[1].trim()}" else null
        }
        if (params.isEmpty()) return url.trim()
        val sep = if (url.contains("?")) "&" else "?"
        return "${url.trim()}$sep${params.joinToString("&")}"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(tool.name, style = MaterialTheme.typography.headlineSmall)
                Text("Supports {{envVar}} placeholders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = { onOpenTool("env_variables") }) { Text("Vars") }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD").forEach { m ->
                FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
            }
        }

        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("Request URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("api_url_input")
        )

        if (tool.id == "http_request_builder") {
            OutlinedTextField(
                value = queryParamsText,
                onValueChange = { queryParamsText = it },
                label = { Text("Query Params (key=value per line)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        }

        OutlinedTextField(
            value = headersText,
            onValueChange = { headersText = it },
            label = { Text("Headers (Key: Value per line)") },
            minLines = 2,
            maxLines = 5,
            textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 12.sp),
            modifier = Modifier.fillMaxWidth()
        )

        if (method !in setOf("GET", "HEAD")) {
            OutlinedTextField(
                value = requestBody,
                onValueChange = { requestBody = it },
                label = { Text("Request Body (JSON / Raw)") },
                minLines = 3,
                maxLines = 8,
                textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 12.sp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    scope.launch {
                        isLoading = true
                        errorMsg = null
                        val res = viewModel.executeApiToolRequest(method, buildFinalUrl(), parseHeaders(), requestBody)
                        isLoading = false
                        res.onSuccess { response = it }
                            .onFailure { errorMsg = it.localizedMessage ?: "HTTP request failed" }
                    }
                },
                enabled = !isLoading,
                modifier = Modifier.weight(1f).testTag("api_send_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text("Send Request")
            }
            OutlinedButton(
                onClick = {
                    val hdrJson = JSONObject(parseHeaders()).toString()
                    viewModel.saveToApiCollection(collectionName, requestName, method, buildFinalUrl(), hdrJson, requestBody)
                    Toast.makeText(context, "Saved to API Collection", Toast.LENGTH_SHORT).show()
                }
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = "Save to Collection", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save")
            }
        }

        if (errorMsg != null) {
            Surface(color = ErrorRed.copy(alpha = 0.14f), shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                Text(errorMsg.orEmpty(), color = ErrorRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }

        response?.let { res ->
            val statusColor = when (res.statusCode) {
                in 200..299 -> SuccessGreen
                in 300..399 -> WarningAmber
                else -> ErrorRed
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(text = "HTTP ${res.statusCode} ${res.statusMessage}", color = statusColor)
                StatusPill(text = "${res.latencyMs} ms", color = MaterialTheme.colorScheme.primary)
                StatusPill(text = "${res.responseSizeBytes} B", color = MaterialTheme.colorScheme.secondary)
            }

            TabRow(selectedTabIndex = responseTab) {
                Tab(selected = responseTab == 0, onClick = { responseTab = 0 }, text = { Text("Body") })
                Tab(selected = responseTab == 1, onClick = { responseTab = 1 }, text = { Text("Headers (${res.headers.size})") })
            }

            if (responseTab == 0) {
                val formatted = remember(res.body) {
                    DevToolsEngine.formatJson(res.body).getOrElse { res.body }
                }
                SyntaxHighlightedCodeCard(
                    code = formatted.ifBlank { "(Empty body)" },
                    language = if (res.body.trimStart().startsWith("{") || res.body.trimStart().startsWith("[")) "JSON" else "HTML"
                )
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        res.headers.forEach { (k, v) ->
                            Text("$k: $v", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestHistoryScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val history by viewModel.apiHistory.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text("Request History", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            if (history.isNotEmpty()) {
                OutlinedButton(onClick = { viewModel.clearApiHistory() }) { Text("Clear") }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (history.isEmpty()) {
            Text("No API requests executed yet. Send a request in API Tester to record history.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(history, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                StatusPill(text = "${item.method} • ${item.statusCode}", color = if (item.statusCode in 200..299) SuccessGreen else ErrorRed)
                                Text("${item.latencyMs} ms", style = MaterialTheme.typography.labelMedium)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(item.url, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(6.dp))
                            Row {
                                OutlinedButton(onClick = {
                                    clipboard.setText(AnnotatedString(item.responseBody))
                                    Toast.makeText(context, "Response copied", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy Response")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApiCollectionsScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val items by viewModel.apiCollections.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var lastOutput by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text("API Collections", style = MaterialTheme.typography.headlineSmall)
        }
        Spacer(Modifier.height(8.dp))
        if (items.isEmpty()) {
            Text("Save endpoints from API Tester to organize them into collections.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(items, key = { it.id }) { ep ->
                    Card(
                        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ep.collectionName} / ${ep.name}", style = MaterialTheme.typography.titleSmall)
                                Text("${ep.method} ${ep.url}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    val res = viewModel.executeApiToolRequest(ep.method, ep.url, emptyMap(), ep.body)
                                    lastOutput = res.fold(
                                        onSuccess = { "HTTP ${it.statusCode} (${it.latencyMs} ms)\n${it.body.take(800)}" },
                                        onFailure = { "Error: ${it.localizedMessage}" }
                                    )
                                }
                            }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Run endpoint")
                            }
                            IconButton(onClick = { viewModel.deleteApiCollectionItem(ep.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete endpoint")
                            }
                        }
                    }
                }
            }
        }
        lastOutput?.let { out ->
            Spacer(Modifier.height(8.dp))
            SyntaxHighlightedCodeCard(code = out, language = "JSON")
        }
    }
}

@Composable
private fun EnvVariablesScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val vars by viewModel.envVars.collectAsStateWithLifecycle()
    var keyName by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Column {
                Text("Environment Variables", style = MaterialTheme.typography.headlineSmall)
                Text("Use {{key}} inside API URLs, headers, or bodies", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(keyName, { keyName = it }, label = { Text("Key (e.g. baseUrl)") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value, { value = it }, label = { Text("Value") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Button(
            onClick = {
                viewModel.saveEnvVar(keyName, value, true)
                keyName = ""
                value = ""
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Save Variable")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(vars, key = { it.keyName }) { env ->
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("{{${env.keyName}}}", fontFamily = JetBrainsMonoFamily, color = MaterialTheme.colorScheme.primary)
                            Text(env.value, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = env.enabled, onCheckedChange = { viewModel.saveEnvVar(env.keyName, env.value, it) })
                        IconButton(onClick = { viewModel.deleteEnvVar(env.keyName) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResponseFormatterScreen(tool: DevToolItem, onBack: () -> Unit) {
    var raw by remember { mutableStateOf("{\"status\":\"ok\",\"items\":[{\"id\":1,\"name\":\"DevPocket\"}]}") }
    var formatted by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text(tool.name, style = MaterialTheme.typography.headlineSmall)
        }
        OutlinedTextField(raw, { raw = it }, label = { Text("Paste API Response") }, minLines = 5, maxLines = 10, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            err = null
            val trimmed = raw.trim()
            when {
                trimmed.startsWith("{") || trimmed.startsWith("[") -> DevToolsEngine.formatJson(trimmed).onSuccess { formatted = it }.onFailure { err = it.localizedMessage }
                trimmed.startsWith("<") -> DevToolsEngine.formatXml(trimmed).onSuccess { formatted = it }.onFailure { err = it.localizedMessage }
                else -> formatted = trimmed
            }
        }, modifier = Modifier.fillMaxWidth()) {
            Text("Format & Inspect")
        }
        err?.let { Text(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall) }
        if (formatted.isNotBlank()) {
            SyntaxHighlightedCodeCard(code = formatted, language = "JSON")
        }
    }
}

@Composable
private fun HeaderViewerScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val history by viewModel.apiHistory.collectAsStateWithLifecycle()
    var rawHeaders by remember(history) {
        mutableStateOf(
            history.firstOrNull()?.responseHeadersJson
                ?: "{\"Content-Type\":\"application/json\",\"Cache-Control\":\"no-store\",\"Strict-Transport-Security\":\"max-age=31536000\"}"
        )
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text("Header Viewer", style = MaterialTheme.typography.headlineSmall)
        }
        OutlinedTextField(rawHeaders, { rawHeaders = it }, label = { Text("Headers JSON or Key: Value") }, minLines = 4, maxLines = 8, modifier = Modifier.fillMaxWidth())
        val parsed = remember(rawHeaders) {
            try {
                val obj = JSONObject(rawHeaders)
                obj.keys().asSequence().map { k -> k to obj.optString(k) }.toList()
            } catch (_: Exception) {
                rawHeaders.lines().mapNotNull { l ->
                    val idx = l.indexOf(':')
                    if (idx > 0) l.substring(0, idx).trim() to l.substring(idx + 1).trim() else null
                }
            }
        }
        parsed.forEach { (k, v) ->
            Card(modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(k, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(v, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp)
                }
            }
        }
    }
}
