package com.example.features.tools

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DevToolsEngine
import com.example.domain.DiffLine
import com.example.domain.QrCodeGenerator
import com.example.ui.components.MarkdownTextView
import com.example.ui.components.QrCodeCanvas
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolDetailScreen(
    toolId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenTool: (String) -> Unit
) {
    BackHandler { onBack() }

    val tool = ToolsRegistry.findById(toolId)
    if (tool == null) {
        onBack()
        return
    }

    // Delegate API Tools to dedicated screen
    if (tool.category == ToolCategory.API) {
        ApiToolRouterScreen(
            tool = tool,
            viewModel = viewModel,
            onBack = onBack,
            onOpenTool = onOpenTool
        )
        return
    }

    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var input by remember(toolId) { mutableStateOf(defaultSampleFor(toolId)) }
    var secondaryInput by remember(toolId) { mutableStateOf(defaultSecondaryFor(toolId)) }
    var output by remember(toolId) { mutableStateOf("") }
    var errorMessage by remember(toolId) { mutableStateOf<String?>(null) }
    var isLoading by remember(toolId) { mutableStateOf(false) }

    // Tool-specific options
    var flagA by remember(toolId) { mutableStateOf(false) }
    var flagB by remember(toolId) { mutableStateOf(false) }
    var countOpt by remember(toolId) { mutableIntStateOf(4) }
    var selectedMode by remember(toolId) { mutableStateOf(defaultModeFor(toolId)) }
    var diffLines by remember(toolId) { mutableStateOf<List<DiffLine>>(emptyList()) }
    var colorArgb by remember(toolId) { mutableStateOf<Int?>(null) }
    var qrMatrix by remember(toolId) { mutableStateOf<QrCodeGenerator.QrMatrix?>(null) }

    // Cron fields
    var cronMin by remember(toolId) { mutableStateOf("*/15") }
    var cronHour by remember(toolId) { mutableStateOf("*") }
    var cronDom by remember(toolId) { mutableStateOf("*") }
    var cronMonth by remember(toolId) { mutableStateOf("*") }
    var cronDow by remember(toolId) { mutableStateOf("1-5") }

    // Chmod bits for Linux helper
    var chmodOwner by remember(toolId) { mutableIntStateOf(7) }
    var chmodGroup by remember(toolId) { mutableIntStateOf(5) }
    var chmodOther by remember(toolId) { mutableIntStateOf(5) }

    fun runTool() {
        errorMessage = null
        diffLines = emptyList()
        qrMatrix = null
        colorArgb = null

        when (toolId) {
            "json_formatter" -> DevToolsEngine.formatJson(input, if (flagA) 4 else 2)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "json_validator" -> DevToolsEngine.validateJson(input)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "json_minifier" -> DevToolsEngine.minifyJson(input)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "html_formatter" -> DevToolsEngine.formatHtml(input)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "css_formatter" -> DevToolsEngine.formatCss(input)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "js_formatter" -> DevToolsEngine.formatJavaScript(input)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "xml_formatter" -> DevToolsEngine.formatXml(input)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "sql_formatter" -> DevToolsEngine.formatSql(input)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "markdown_preview" -> { output = input }
            "regex_tester" -> DevToolsEngine.testRegex(input, secondaryInput, flagA, flagB)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "base64_encoder" -> DevToolsEngine.encodeBase64(input, flagA)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "base64_decoder" -> DevToolsEngine.decodeBase64(input, flagA)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "url_encoder" -> DevToolsEngine.encodeUrl(input)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "url_decoder" -> DevToolsEngine.decodeUrl(input)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "uuid_generator" -> { output = DevToolsEngine.generateUuids(countOpt, flagA, flagB) }
            "hash_generator" -> {
                val hashes = DevToolsEngine.generateHashes(input)
                output = hashes.entries.joinToString("\n\n") { "${it.key}:\n${it.value}" }
            }
            "text_diff" -> {
                diffLines = DevToolsEngine.computeLineDiff(input, secondaryInput)
                output = diffLines.joinToString("\n") { "${it.prefix} ${it.text}" }
            }
            "case_converter" -> {
                val cases = DevToolsEngine.convertCases(input)
                output = if (cases.isEmpty()) "" else cases.entries.joinToString("\n") { "${it.key}: ${it.value}" }
            }
            "word_counter", "character_counter" -> {
                output = DevToolsEngine.countWordsAndChars(input)
            }
            "timestamp_converter" -> DevToolsEngine.convertTimestamp(input)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "color_converter" -> DevToolsEngine.convertColor(input)
                .onSuccess { (argb, text) ->
                    colorArgb = argb
                    output = text
                }.onFailure { errorMessage = it.localizedMessage }
            "qr_generator" -> QrCodeGenerator.generate(input)
                .onSuccess { matrix ->
                    qrMatrix = matrix
                    output = "Generated ${matrix.size}x${matrix.size} QR Matrix (ECC-M) for ${input.toByteArray().size} bytes."
                }.onFailure { errorMessage = it.localizedMessage }
            "jwt_decoder" -> DevToolsEngine.decodeJwt(input)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "version_comparator" -> DevToolsEngine.compareVersions(input, secondaryInput)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "cron_generator" -> {
                val (expr, desc) = DevToolsEngine.explainCron(cronMin, cronHour, cronDom, cronMonth, cronDow)
                output = "Cron Expression:\n$expr\n\nSchedule:\n$desc"
            }
            "lorem_generator" -> {
                output = DevToolsEngine.generateLorem(countOpt, flagA)
            }
            "random_data" -> {
                output = DevToolsEngine.generateRandomData(selectedMode, countOpt)
            }
            "html_entity" -> {
                output = if (selectedMode == "Decode") {
                    DevToolsEngine.decodeHtmlEntities(input)
                } else {
                    DevToolsEngine.encodeHtmlEntities(input)
                }
            }
            "text_converter" -> DevToolsEngine.transformText(input, selectedMode)
                .onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
            "git_helper" -> {
                val matches = DevToolsEngine.gitCommandCatalog.filter {
                    input.isBlank() || it.first.contains(input, true) || it.second.contains(input, true)
                }
                output = matches.joinToString("\n\n") { "${it.first}\n  ${it.second}" }.ifBlank { "No matching Git commands." }
            }
            "linux_helper" -> {
                val chmodStr = "$chmodOwner$chmodGroup$chmodOther"
                val matches = DevToolsEngine.linuxCommandCatalog.filter {
                    input.isBlank() || it.first.contains(input, true) || it.second.contains(input, true)
                }
                output = "chmod $chmodStr <file>\n\n" + matches.joinToString("\n\n") { "${it.first}\n  ${it.second}" }
            }
            "dns_lookup", "ip_info", "domain_info", "url_info", "http_header_checker", "ssl_info" -> {
                scope.launch {
                    isLoading = true
                    val res = when (toolId) {
                        "dns_lookup" -> viewModel.networkTools.dnsLookup(input, selectedMode)
                        "ip_info" -> viewModel.networkTools.ipLookup(input)
                        "domain_info" -> viewModel.networkTools.domainWhoisRdap(input)
                        "url_info" -> viewModel.networkTools.inspectUrlInfo(input)
                        "http_header_checker" -> viewModel.networkTools.checkHttpHeaders(input)
                        else -> viewModel.networkTools.inspectSslCertificate(input)
                    }
                    isLoading = false
                    res.onSuccess { output = it }.onFailure { errorMessage = it.localizedMessage }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header bar
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("tool_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(tool.name, style = MaterialTheme.typography.headlineSmall)
                Text(tool.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Tool-specific controls
        when (toolId) {
            "cron_generator" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(cronMin, { cronMin = it }, label = { Text("Min") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(cronHour, { cronHour = it }, label = { Text("Hour") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(cronDom, { cronDom = it }, label = { Text("Day") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(cronMonth, { cronMonth = it }, label = { Text("Mon") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(cronDow, { cronDow = it }, label = { Text("Wday") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            "linux_helper" -> {
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Chmod Calculator: $chmodOwner$chmodGroup$chmodOther", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Owner" to chmodOwner, "Group" to chmodGroup, "Other" to chmodOther).forEachIndexed { idx, (lbl, valNum) ->
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("$lbl ($valNum)", style = MaterialTheme.typography.bodySmall)
                                    Slider(
                                        value = valNum.toFloat(),
                                        onValueChange = {
                                            val v = it.toInt().coerceIn(0, 7)
                                            when (idx) {
                                                0 -> chmodOwner = v
                                                1 -> chmodGroup = v
                                                else -> chmodOther = v
                                            }
                                        },
                                        valueRange = 0f..7f,
                                        steps = 6
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Filter Linux commands") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            else -> {
                if (toolId !in setOf("uuid_generator", "lorem_generator", "random_data")) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text(primaryInputLabel(toolId)) },
                        minLines = if (toolId in setOf("ip_info", "dns_lookup", "domain_info", "url_info", "http_header_checker", "ssl_info", "version_comparator", "color_converter", "timestamp_converter", "git_helper")) 1 else 4,
                        maxLines = 10,
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 13.sp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tool_input_field")
                    )
                }
            }
        }

        // Secondary inputs
        if (toolId in setOf("regex_tester", "text_diff", "version_comparator")) {
            OutlinedTextField(
                value = secondaryInput,
                onValueChange = { secondaryInput = it },
                label = {
                    Text(
                        when (toolId) {
                            "regex_tester" -> "Test Text"
                            "text_diff" -> "Modified Text"
                            else -> "Version 2"
                        }
                    )
                },
                minLines = if (toolId == "version_comparator") 1 else 4,
                maxLines = 8,
                textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 13.sp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Options row
        when (toolId) {
            "json_formatter" -> OptionCheck("Use 4-space indentation", flagA) { flagA = it }
            "base64_encoder", "base64_decoder" -> OptionCheck("URL-Safe Base64", flagA) { flagA = it }
            "regex_tester" -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OptionCheck("Ignore Case", flagA) { flagA = it }
                OptionCheck("Multiline", flagB) { flagB = it }
            }
            "uuid_generator" -> {
                Text("Count: $countOpt", style = MaterialTheme.typography.labelLarge)
                Slider(value = countOpt.toFloat(), onValueChange = { countOpt = it.toInt().coerceIn(1, 25) }, valueRange = 1f..25f)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OptionCheck("Uppercase", flagA) { flagA = it }
                    OptionCheck("No Hyphens", flagB) { flagB = it }
                }
            }
            "lorem_generator" -> {
                Text("Paragraphs: $countOpt", style = MaterialTheme.typography.labelLarge)
                Slider(value = countOpt.toFloat(), onValueChange = { countOpt = it.toInt().coerceIn(1, 10) }, valueRange = 1f..10f)
                OptionCheck("Tech / Developer Ipsum", flagA) { flagA = it }
            }
            "random_data" -> {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Users JSON", "Emails", "IPv4 Addresses", "MAC Addresses").forEach { mode ->
                        FilterChip(selected = selectedMode == mode, onClick = { selectedMode = mode }, label = { Text(mode) })
                    }
                }
                Text("Items: $countOpt", style = MaterialTheme.typography.labelLarge)
                Slider(value = countOpt.toFloat(), onValueChange = { countOpt = it.toInt().coerceIn(1, 20) }, valueRange = 1f..20f)
            }
            "html_entity" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Encode", "Decode").forEach { mode ->
                        FilterChip(selected = selectedMode == mode, onClick = { selectedMode = mode }, label = { Text(mode) })
                    }
                }
            }
            "text_converter" -> {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Text -> Binary", "Binary -> Text", "Text -> Hex", "Hex -> Text", "Reverse", "Sort Lines", "Deduplicate Lines").forEach { mode ->
                        FilterChip(selected = selectedMode == mode, onClick = { selectedMode = mode }, label = { Text(mode) })
                    }
                }
            }
            "dns_lookup" -> {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("A", "AAAA", "MX", "TXT", "NS", "CNAME").forEach { rType ->
                        FilterChip(selected = selectedMode == rType, onClick = { selectedMode = rType }, label = { Text(rType) })
                    }
                }
            }
        }

        // Action buttons: Run, Copy, Clear
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { runTool() },
                enabled = !isLoading,
                modifier = Modifier
                    .weight(1f)
                    .testTag("tool_run_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(if (toolId in setOf("dns_lookup", "ip_info", "domain_info", "url_info", "http_header_checker", "ssl_info")) "Lookup" else "Run")
            }
            OutlinedButton(
                onClick = {
                    val toCopy = output.ifBlank { input }
                    clipboard.setText(AnnotatedString(toCopy))
                    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.testTag("tool_copy_button")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Copy")
            }
            OutlinedButton(
                onClick = {
                    input = ""
                    secondaryInput = ""
                    output = ""
                    errorMessage = null
                    diffLines = emptyList()
                    qrMatrix = null
                    colorArgb = null
                },
                modifier = Modifier.testTag("tool_clear_button")
            ) {
                Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(18.dp))
            }
        }

        if (toolId == "timestamp_converter") {
            OutlinedButton(
                onClick = {
                    input = (System.currentTimeMillis() / 1000L).toString()
                    runTool()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Use Current Unix Timestamp")
            }
        }

        // Error banner
        if (errorMessage != null) {
            Surface(
                color = ErrorRed.copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = errorMessage.orEmpty(),
                    color = ErrorRed,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Special Visual Outputs (Color preview, QR code, Markdown preview, Diff lines, or standard output)
        colorArgb?.let { argb ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(Color(argb))
                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            )
        }

        qrMatrix?.let { matrix ->
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                QrCodeCanvas(matrix = matrix)
            }
        }

        if (toolId == "markdown_preview" && output.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                MarkdownTextView(markdown = output, modifier = Modifier.padding(14.dp))
            }
        } else if (diffLines.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    diffLines.forEach { d ->
                        val bg = when (d.prefix) {
                            "+" -> SuccessGreen.copy(alpha = 0.16f)
                            "-" -> ErrorRed.copy(alpha = 0.16f)
                            else -> Color.Transparent
                        }
                        val fg = when (d.prefix) {
                            "+" -> SuccessGreen
                            "-" -> ErrorRed
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Text(
                            text = "${d.prefix} ${d.text}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = fg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bg, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        } else if (output.isNotBlank()) {
            OutlinedTextField(
                value = output,
                onValueChange = {},
                readOnly = true,
                label = { Text("Output") },
                minLines = 4,
                maxLines = 18,
                textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 13.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_output_field")
            )
        }
    }
}

@Composable
private fun OptionCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable { onChange(!checked) }
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

private fun primaryInputLabel(toolId: String): String = when (toolId) {
    "regex_tester" -> "Regex Pattern"
    "text_diff" -> "Original Text"
    "version_comparator" -> "Version 1 (SemVer)"
    "dns_lookup", "domain_info" -> "Domain Name (e.g. github.com)"
    "ip_info" -> "IPv4 / IPv6 Address (blank = your IP)"
    "url_info", "http_header_checker" -> "URL (e.g. https://api.github.com)"
    "ssl_info" -> "Hostname (e.g. github.com)"
    "color_converter" -> "HEX Color (e.g. #06B6D4)"
    "timestamp_converter" -> "Epoch (sec/ms) or ISO-8601"
    "git_helper" -> "Filter Git commands"
    else -> "Input"
}

private fun defaultModeFor(toolId: String): String = when (toolId) {
    "dns_lookup" -> "A"
    "random_data" -> "Users JSON"
    "html_entity" -> "Encode"
    "text_converter" -> "Text -> Binary"
    else -> ""
}

private fun defaultSampleFor(toolId: String): String = when (toolId) {
    "json_formatter", "json_validator", "json_minifier" -> "{\"app\":\"DevPocket\",\"version\":1,\"features\":[\"Code\",\"API\",\"AI\"]}"
    "html_formatter" -> "<div class=\"card\"><h1>DevPocket</h1><p>Developer toolkit</p></div>"
    "css_formatter" -> ".card{background:#0f172a;color:#fff;padding:16px;border-radius:12px}"
    "js_formatter" -> "function greet(name){const msg='Hello '+name;console.log(msg);return msg;}"
    "xml_formatter" -> "<toolkit><name>DevPocket</name><tools count=\"46\"/></toolkit>"
    "sql_formatter" -> "select id, name, category from tools where offline = 1 and category = 'Code' order by name asc"
    "markdown_preview" -> "# DevPocket\n\nWrite **clean** code with `Kotlin` & `Compose`.\n\n```kotlin\nfun hello() = println(\"DevPocket\")\n```"
    "regex_tester" -> "([a-zA-Z0-9._-]+)@([a-zA-Z0-9.-]+\\.[a-zA-Z]{2,})"
    "base64_encoder", "hash_generator", "word_counter", "character_counter", "text_converter" -> "DevPocket Developer Toolkit"
    "base64_decoder" -> "RGV2UG9ja2V0IERldmVsb3BlciBUb29sa2l0"
    "url_encoder" -> "https://api.github.com/search/repositories?q=kotlin compose"
    "url_decoder" -> "https%3A%2F%2Fapi.github.com%2Fsearch%2Frepositories%3Fq%3Dkotlin%20compose"
    "text_diff" -> "fun greet() {\n    println(\"Hello\")\n}"
    "case_converter" -> "dev pocket toolkit_v2"
    "timestamp_converter" -> "1765550000"
    "color_converter" -> "#06B6D4"
    "qr_generator" -> "https://github.com"
    "jwt_decoder" -> "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJkZXYxMjMiLCJuYW1lIjoiRGV2UG9ja2V0IiwiaWF0IjoxNzAwMDAwMDAwfQ.signature_placeholder"
    "version_comparator" -> "2.1.0"
    "html_entity" -> "<script>alert(\"DevPocket & You\")</script>"
    "dns_lookup", "domain_info", "ssl_info" -> "github.com"
    "ip_info" -> "8.8.8.8"
    "url_info", "http_header_checker" -> "https://api.github.com"
    else -> ""
}

private fun defaultSecondaryFor(toolId: String): String = when (toolId) {
    "regex_tester" -> "Contact dev@devpocket.app or support@example.org for API keys."
    "text_diff" -> "fun greet(name: String) {\n    println(\"Hello \$name\")\n}"
    "version_comparator" -> "2.0.5"
    else -> ""
}
