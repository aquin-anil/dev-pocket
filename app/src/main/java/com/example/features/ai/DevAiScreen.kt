package com.example.features.ai

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.prefs.AiProviderOption
import com.example.core.prefs.AppPreferencesState
import com.example.data.local.AiMessageEntity
import com.example.data.local.AiSessionEntity
import com.example.ui.components.MarkdownTextView
import com.example.viewmodel.AiChatState

private val QUICK_PROMPTS = listOf(
    "Explain Code" to "Explain this code step by step in simple English:\n",
    "Generate Code" to "Write clean, well-commented code for: ",
    "Debug Error" to "Find the bug in this code and fix it:\n",
    "Optimize" to "Optimize this code for readability and performance:\n",
    "Convert Lang" to "Convert this code to Kotlin:\n",
    "Write SQL" to "Write a SQL query for: ",
    "Write Regex" to "Write and explain a regex pattern for: ",
    "Git Help" to "Give me the exact Git command for: ",
    "Tutor Me" to "Teach me this programming concept simply with an example: "
)

private val GEMINI_MODELS = listOf(
    "gemini-4-hydrogen" to "Gemini 4 Hydrogen (Fast)",
    "gemini-3.5-flash-lite" to "Gemini 3.5 Flash Lite",
    "gemini-3.8-flash" to "Gemini 3.8 Flash"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevAiScreen(
    prefs: AppPreferencesState,
    sessions: List<AiSessionEntity>,
    messages: List<AiMessageEntity>,
    chatState: AiChatState,
    onSendMessage: (String) -> Unit,
    onRegenerate: () -> Unit,
    onNewChat: () -> Unit,
    onSelectSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onSelectGeminiModel: (String) -> Unit,
    onOpenCodeInEditor: (language: String, code: String, name: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var input by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showModelMenu by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, chatState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val activeModelLabel = if (prefs.aiProvider == AiProviderOption.GEMINI_AI_LOGIC) {
        GEMINI_MODELS.firstOrNull { it.first == prefs.geminiModel }?.second ?: prefs.geminiModel
    } else {
        "OpenRouter: ${prefs.openRouterModel}"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("DevAI Assistant", style = MaterialTheme.typography.titleLarge)
                            Box {
                                Text(
                                    text = activeModelLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable {
                                        if (prefs.aiProvider == AiProviderOption.GEMINI_AI_LOGIC) showModelMenu = true
                                    }
                                )
                                DropdownMenu(expanded = showModelMenu, onDismissRequest = { showModelMenu = false }) {
                                    GEMINI_MODELS.forEach { (id, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                onSelectGeminiModel(id)
                                                showModelMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row {
                        IconButton(onClick = onNewChat, modifier = Modifier.testTag("devai_new_chat")) {
                            Icon(Icons.Default.AddComment, contentDescription = "New chat")
                        }
                        IconButton(onClick = { showHistorySheet = true }, modifier = Modifier.testTag("devai_history")) {
                            Icon(Icons.Default.History, contentDescription = "Chat history")
                        }
                    }
                }

                // Accuracy Disclaimer Banner
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "AI responses can contain mistakes. Always verify generated code, SQL, and security logic before production use.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Chat Transcript
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && chatState is AiChatState.Idle) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("What can DevAI help you build?", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap a quick prompt below or type any coding question, error trace, SQL request, regex pattern, or language conversion.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(if (isUser) 0.88f else 0.97f)
                            .border(
                                1.dp,
                                if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline,
                                MaterialTheme.shapes.medium
                            ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isUser)
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isUser) "You" else "DevAI",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(msg.content))
                                        Toast.makeText(context, "Copied response", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy message", modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            if (isUser) {
                                Text(msg.content, style = MaterialTheme.typography.bodyMedium)
                            } else {
                                MarkdownTextView(
                                    markdown = msg.content,
                                    onOpenCodeInEditor = { lang, code ->
                                        onOpenCodeInEditor(lang, code, "devai_${lang.lowercase()}.txt")
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Streaming / Loading / Error indicators
            when (chatState) {
                is AiChatState.Loading -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("DevAI is thinking...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                is AiChatState.Streaming -> {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), MaterialTheme.shapes.medium),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("DevAI (streaming...)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(4.dp))
                                MarkdownTextView(markdown = chatState.partialText)
                            }
                        }
                    }
                }
                is AiChatState.Error -> {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.14f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(8.dp))
                                Text(chatState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                AiChatState.Idle -> Unit
            }
        }

        // Quick Prompt Chips + Regenerate
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (messages.isNotEmpty() && chatState is AiChatState.Idle) {
                item {
                    FilterChip(
                        selected = false,
                        onClick = onRegenerate,
                        leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Regenerate") }
                    )
                }
            }
            items(QUICK_PROMPTS) { (label, prefix) ->
                FilterChip(
                    selected = false,
                    onClick = { input = prefix + input },
                    label = { Text(label) }
                )
            }
        }

        // Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask DevAI anything about code...") },
                maxLines = 4,
                modifier = Modifier
                    .weight(1f)
                    .testTag("devai_prompt_input")
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(enabled = input.isNotBlank() && chatState !is AiChatState.Loading && chatState !is AiChatState.Streaming) {
                        val toSend = input
                        input = ""
                        onSendMessage(toSend)
                    }
                    .testTag("devai_send_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send prompt",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("DevAI Chat History", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                if (sessions.isEmpty()) {
                    Text("No saved chat sessions yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(sessions, key = { it.id }) { sess ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectSession(sess.id)
                                        showHistorySheet = false
                                    },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sess.title, style = MaterialTheme.typography.titleSmall)
                                        Text("${sess.modelName} • ${sess.preview}", style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                    }
                                    IconButton(onClick = { onDeleteSession(sess.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete session", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
