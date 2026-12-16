package com.example.features.profile

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.core.prefs.AccentColorOption
import com.example.core.prefs.AiProviderOption
import com.example.core.prefs.AppPreferencesState
import com.example.core.prefs.EditorThemeOption
import com.example.core.prefs.ThemeMode
import com.example.core.security.SecureKeyStore
import com.example.ui.components.GoogleSignInButton
import com.example.ui.components.StatusPill
import com.example.ui.components.signOutUser
import com.example.ui.theme.SuccessGreen

@Composable
fun ProfileSettingsScreen(
    isSignedIn: Boolean,
    displayName: String,
    username: String,
    email: String?,
    photoUrl: String?,
    prefs: AppPreferencesState,
    keyStore: SecureKeyStore,
    syncMessage: String?,
    onAuthSuccess: () -> Unit,
    onSignedOut: () -> Unit,
    onSyncNow: () -> Unit,
    onClearSyncMessage: () -> Unit,
    onUpdateProfile: (name: String, username: String, level: String, languages: String) -> Unit,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onChangeAccent: (AccentColorOption) -> Unit,
    onChangeFontSize: (Int) -> Unit,
    onChangeEditorTheme: (EditorThemeOption) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
    onChangeSandboxEndpoint: (String) -> Unit,
    onChangeAiProvider: (AiProviderOption) -> Unit,
    onChangeOpenRouterModel: (String) -> Unit,
    onUpdateNotificationPref: (String, Boolean) -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenSnippets: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenDevAi: () -> Unit,
    onExportAllDataJson: () -> String,
    onClearCache: (Context) -> Unit,
    onDeleteAccount: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showEditProfile by remember { mutableStateOf(false) }
    var showPlanDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var openRouterKeyInput by remember {
        mutableStateOf(keyStore.getSecret(SecureKeyStore.KEY_OPENROUTER_API_KEY).orEmpty())
    }
    var openRouterModelInput by remember(prefs.openRouterModel) { mutableStateOf(prefs.openRouterModel) }
    var sandboxUrlInput by remember(prefs.sandboxEndpoint) { mutableStateOf(prefs.sandboxEndpoint) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(context, "Notification permission denied. Local reminders disabled.", Toast.LENGTH_SHORT).show()
        }
    }

    val exportAllLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportAllDataJson().toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "DevPocket backup exported", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Export error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun requestNotificationPermIfNeeded(onToggle: () -> Unit) {
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        onToggle()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = "User avatar",
                                modifier = Modifier.size(64.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_default_avatar),
                                contentDescription = "Developer avatar",
                                modifier = Modifier.size(64.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(displayName, style = MaterialTheme.typography.titleLarge)
                            Text("@$username • ${prefs.developerLevel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!email.isNullOrBlank()) {
                                Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(4.dp))
                            StatusPill(text = prefs.subscriptionTier.label, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { showEditProfile = true }, modifier = Modifier.testTag("edit_profile_button")) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit profile")
                        }
                    }

                    Text(
                        "Languages: ${prefs.favoriteLanguages}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (isSignedIn) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onSyncNow,
                                modifier = Modifier.weight(1f).testTag("sync_now_button")
                            ) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sync Cloud")
                            }
                            OutlinedButton(
                                onClick = {
                                    signOutUser(credentialManager, scope, onSignedOut)
                                },
                                modifier = Modifier.weight(1f).testTag("sign_out_button")
                            ) {
                                Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sign Out")
                            }
                        }
                    } else {
                        GoogleSignInButton(
                            label = "Sign in with Google for Cloud Sync",
                            onAuthSuccess = onAuthSuccess,
                            onAuthError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
                        )
                    }

                    if (!syncMessage.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(syncMessage, style = MaterialTheme.typography.bodySmall, color = SuccessGreen, modifier = Modifier.weight(1f))
                            TextButton(onClick = onClearSyncMessage) { Text("Dismiss") }
                        }
                    }
                }
            }
        }

        // Workspace Quick Modules
        item {
            SectionTitle("Workspace & Integrations")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkspaceChip("GitHub", Icons.Default.Hub, Modifier.weight(1f), onOpenGitHub)
                WorkspaceChip("Snippets", Icons.Default.Bookmark, Modifier.weight(1f), onOpenSnippets)
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkspaceChip("Projects", Icons.Default.Folder, Modifier.weight(1f), onOpenProjects)
                WorkspaceChip("DevAI", Icons.Default.AutoAwesome, Modifier.weight(1f), onOpenDevAi)
            }
        }

        // Appearance & Theme
        item {
            SectionTitle("Appearance & Accent")
            SettingsCard {
                Text("Theme Mode", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onChangeThemeMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Accent Color", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AccentColorOption.entries) { opt ->
                        val selected = prefs.accentColor == opt
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(opt.hex))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { onChangeAccent(opt) }
                        )
                    }
                }
            }
        }

        // Code Editor Settings
        item {
            SectionTitle("Code Editor Settings")
            SettingsCard {
                Text("Font Size: ${prefs.editorFontSizeSp} sp", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = prefs.editorFontSizeSp.toFloat(),
                    onValueChange = { onChangeFontSize(it.toInt()) },
                    valueRange = 11f..22f,
                    steps = 10
                )
                Text("Editor Color Theme", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EditorThemeOption.entries) { opt ->
                        FilterChip(
                            selected = prefs.editorTheme == opt,
                            onClick = { onChangeEditorTheme(opt) },
                            label = { Text(opt.label) }
                        )
                    }
                }
                SwitchRow("Auto-Save Files", prefs.autoSaveEditor, onToggleAutoSave)
                OutlinedTextField(
                    value = sandboxUrlInput,
                    onValueChange = { sandboxUrlInput = it },
                    label = { Text("Remote Sandbox URL (Piston compatible)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = {
                    onChangeSandboxEndpoint(sandboxUrlInput.trim())
                    Toast.makeText(context, "Sandbox URL saved", Toast.LENGTH_SHORT).show()
                }) { Text("Save Sandbox URL") }
            }
        }

        // AI Provider Settings
        item {
            SectionTitle("DevAI Provider Settings")
            SettingsCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiProviderOption.entries.forEach { p ->
                        FilterChip(
                            selected = prefs.aiProvider == p,
                            onClick = { onChangeAiProvider(p) },
                            label = { Text(p.label) }
                        )
                    }
                }
                if (prefs.aiProvider == AiProviderOption.OPENROUTER_BYOK) {
                    OutlinedTextField(
                        value = openRouterKeyInput,
                        onValueChange = { openRouterKeyInput = it },
                        label = { Text("OpenRouter API Key (Encrypted in Keystore)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = openRouterModelInput,
                        onValueChange = { openRouterModelInput = it },
                        label = { Text("OpenRouter Model ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = {
                        keyStore.putSecret(SecureKeyStore.KEY_OPENROUTER_API_KEY, openRouterKeyInput.trim())
                        onChangeOpenRouterModel(openRouterModelInput.trim())
                        Toast.makeText(context, "OpenRouter settings saved securely", Toast.LENGTH_SHORT).show()
                    }) { Text("Save OpenRouter Key") }
                } else {
                    Text(
                        "Using built-in Gemini AI Logic (free tier, no manual API key required).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Notifications Settings
        item {
            SectionTitle("Notifications")
            SettingsCard {
                SwitchRow("Learning Reminders", prefs.learningReminders) { enabled ->
                    requestNotificationPermIfNeeded { onUpdateNotificationPref("learning", enabled) }
                }
                SwitchRow("Daily Coding Challenges", prefs.challengeReminders) { enabled ->
                    requestNotificationPermIfNeeded { onUpdateNotificationPref("challenge", enabled) }
                }
                SwitchRow("Project Updates", prefs.projectReminders) { enabled ->
                    requestNotificationPermIfNeeded { onUpdateNotificationPref("project", enabled) }
                }
                SwitchRow("Cloud Sync Alerts", prefs.syncUpdates) { enabled ->
                    requestNotificationPermIfNeeded { onUpdateNotificationPref("sync", enabled) }
                }
                SwitchRow("Developer News", prefs.devNews) { enabled ->
                    requestNotificationPermIfNeeded { onUpdateNotificationPref("news", enabled) }
                }
                OutlinedButton(
                    onClick = {
                        requestNotificationPermIfNeeded {
                            showSampleReminderNotification(context)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send Test Study Notification")
                }
            }
        }

        // Plan, Data & Legal
        item {
            SectionTitle("Subscription, Data & Legal")
            SettingsCard {
                OutlinedButton(onClick = { showPlanDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Free vs Pro Architecture")
                }
                OutlinedButton(onClick = { exportAllLauncher.launch("devpocket_backup.json") }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export All Data (JSON)")
                }
                OutlinedButton(onClick = {
                    onClearCache(context)
                    Toast.makeText(context, "Cache and API history cleared", Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.fillMaxWidth()) {
                    Text("Clear Local Cache & History")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { showAboutDialog = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("About")
                    }
                    TextButton(onClick = { showPrivacyDialog = true }, modifier = Modifier.weight(1f)) { Text("Privacy") }
                    TextButton(onClick = { showTermsDialog = true }, modifier = Modifier.weight(1f)) { Text("Terms") }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "APK Version",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • ${BuildConfig.BUILD_TYPE}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("apk_version_text")
                    )
                }
                if (isSignedIn) {
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Delete Cloud Account & Data")
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        var nameInput by remember { mutableStateOf(displayName) }
        var userInput by remember { mutableStateOf(username) }
        var levelInput by remember { mutableStateOf(prefs.developerLevel) }
        var langInput by remember { mutableStateOf(prefs.favoriteLanguages) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Edit Developer Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Display Name") }, singleLine = true)
                    OutlinedTextField(value = userInput, onValueChange = { userInput = it }, label = { Text("Username") }, singleLine = true)
                    OutlinedTextField(value = levelInput, onValueChange = { levelInput = it }, label = { Text("Experience Level") }, singleLine = true)
                    OutlinedTextField(value = langInput, onValueChange = { langInput = it }, label = { Text("Favorite Languages") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(nameInput.trim(), userInput.trim(), levelInput.trim(), langInput.trim())
                    showEditProfile = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text("Cancel") }
            }
        )
    }

    if (showPlanDialog) {
        AlertDialog(
            onDismissRequest = { showPlanDialog = false },
            title = { Text("Free vs Pro Architecture") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Free Plan (Active):", fontWeight = FontWeight.Bold)
                    Text("• All 46 developer, API, utility, and network tools\n• Full offline Code Editor (16 languages)\n• Local SQLite Projects, Snippets & 14 Courses\n• Built-in DevAI & GitHub repository explorer", style = MaterialTheme.typography.bodySmall)
                    Text("Pro Plan (Optional Future Expansion):", fontWeight = FontWeight.Bold)
                    Text("• Unlimited team cloud workspaces\n• Priority dedicated execution sandboxes\n• Custom CI/CD webhook triggers", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showPlanDialog = false }) { Text("Close") } }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About DevPocket") },
            text = {
                Text(
                    "DevPocket v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})\n" +
                        "Package: ${BuildConfig.APPLICATION_ID}\n" +
                        "Everything a developer needs, in one pocket.\n\n" +
                        "Built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, and Firebase."
                )
            },
            confirmButton = { TextButton(onClick = { showAboutDialog = false }) { Text("OK") } }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy") },
            text = { Text("Your local files, snippets, and API history stay stored on your device. GitHub tokens and optional OpenRouter keys are encrypted locally using Android Keystore AES-256-GCM. When signed in with Google, only your synced workspace data is stored in your private Cloud Firestore user subtree.") },
            confirmButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") } }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text("Terms & Conditions") },
            text = { Text("DevPocket developer tools, network inspections, and AI responses are provided as-is for educational and development productivity. Only inspect domains and APIs you own or have permission to test.") },
            confirmButton = { TextButton(onClick = { showTermsDialog = false }) { Text("Close") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account?") },
            text = { Text("This permanently deletes your cloud profile, synced projects, snippets, and AI sessions from Firebase.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Forever") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun WorkspaceChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clickable { onClick() }
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.titleSmall)
        }
    }
}

private fun showSampleReminderNotification(context: Context) {
    try {
        val channelId = "devpocket_reminders"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(channelId, "DevPocket Reminders", NotificationManager.IMPORTANCE_DEFAULT)
            nm.createNotificationChannel(ch)
        }
        val canPost = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (canPost) {
            val notif = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("DevPocket Daily Coding Reminder")
                .setContentText("Ready for today's challenge and a quick Kotlin lesson?")
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(1001, notif)
        }
    } catch (_: Exception) {
    }
}
