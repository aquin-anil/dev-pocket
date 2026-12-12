package com.example.core.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "devpocket_preferences")

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class AccentColorOption(val label: String, val hex: Long) {
    CYAN("Electric Cyan", 0xFF06B6D4),
    BLUE("Cobalt Blue", 0xFF3B82F6),
    EMERALD("Terminal Emerald", 0xFF10B981),
    VIOLET("Neon Violet", 0xFF8B5CF6),
    AMBER("Warm Amber", 0xFFF59E0B)
}

enum class EditorThemeOption(val label: String) {
    MIDNIGHT_NAVY("Midnight Navy"),
    MONOKAI_PRO("Monokai Pro"),
    DRACULA("Dracula"),
    GITHUB_LIGHT("GitHub Light")
}

enum class AiProviderOption(val label: String) {
    GEMINI_AI_LOGIC("Gemini (Built-in)"),
    OPENROUTER_BYOK("OpenRouter (Custom Key)")
}

enum class SubscriptionTier(val label: String) {
    FREE("Free Plan"),
    PRO("Pro Plan")
}

data class AppPreferencesState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentColor: AccentColorOption = AccentColorOption.CYAN,
    val editorFontSizeSp: Int = 14,
    val editorTheme: EditorThemeOption = EditorThemeOption.MIDNIGHT_NAVY,
    val autoSaveEditor: Boolean = true,
    val aiProvider: AiProviderOption = AiProviderOption.GEMINI_AI_LOGIC,
    val geminiModel: String = "gemini-4-hydrogen",
    val openRouterModel: String = "meta-llama/llama-3.3-70b-instruct:free",
    val learningReminders: Boolean = true,
    val challengeReminders: Boolean = true,
    val projectReminders: Boolean = true,
    val syncUpdates: Boolean = true,
    val devNews: Boolean = false,
    val subscriptionTier: SubscriptionTier = SubscriptionTier.FREE,
    val sandboxEndpoint: String = "https://emkc.org/api/v2/piston/execute",
    val lastCourseId: String = "kotlin",
    val lastLessonId: String = "kotlin_1",
    val showQuickToolsWidget: Boolean = true,
    val showRecentFilesWidget: Boolean = true,
    val showProjectsWidget: Boolean = true,
    val showSnippetsWidget: Boolean = true,
    val showGitHubWidget: Boolean = true,
    val showDailyChallengeWidget: Boolean = true,
    val showLearningWidget: Boolean = true,
    val showResourcesWidget: Boolean = true,
    val completedDailyChallengeDate: String = "",
    val offlineModeChosen: Boolean = false,
    val developerLevel: String = "Intermediate",
    val favoriteLanguages: String = "Kotlin, TypeScript, Python",
    val customDisplayName: String = "",
    val customUsername: String = ""
)

class UserPreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.dataStore

    val preferencesFlow: Flow<AppPreferencesState> = dataStore.data.map { prefs ->
        AppPreferencesState(
            themeMode = enumValues<ThemeMode>().firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: ThemeMode.DARK,
            accentColor = enumValues<AccentColorOption>().firstOrNull { it.name == prefs[Keys.ACCENT_COLOR] } ?: AccentColorOption.CYAN,
            editorFontSizeSp = (prefs[Keys.EDITOR_FONT_SIZE] ?: 14).coerceIn(11, 22),
            editorTheme = enumValues<EditorThemeOption>().firstOrNull { it.name == prefs[Keys.EDITOR_THEME] } ?: EditorThemeOption.MIDNIGHT_NAVY,
            autoSaveEditor = prefs[Keys.AUTO_SAVE_EDITOR] ?: true,
            aiProvider = enumValues<AiProviderOption>().firstOrNull { it.name == prefs[Keys.AI_PROVIDER] } ?: AiProviderOption.GEMINI_AI_LOGIC,
            geminiModel = prefs[Keys.GEMINI_MODEL] ?: "gemini-4-hydrogen",
            openRouterModel = prefs[Keys.OPENROUTER_MODEL] ?: "meta-llama/llama-3.3-70b-instruct:free",
            learningReminders = prefs[Keys.LEARNING_REMINDERS] ?: true,
            challengeReminders = prefs[Keys.CHALLENGE_REMINDERS] ?: true,
            projectReminders = prefs[Keys.PROJECT_REMINDERS] ?: true,
            syncUpdates = prefs[Keys.SYNC_UPDATES] ?: true,
            devNews = prefs[Keys.DEV_NEWS] ?: false,
            subscriptionTier = enumValues<SubscriptionTier>().firstOrNull { it.name == prefs[Keys.SUBSCRIPTION_TIER] } ?: SubscriptionTier.FREE,
            sandboxEndpoint = prefs[Keys.SANDBOX_ENDPOINT] ?: "https://emkc.org/api/v2/piston/execute",
            lastCourseId = prefs[Keys.LAST_COURSE_ID] ?: "kotlin",
            lastLessonId = prefs[Keys.LAST_LESSON_ID] ?: "kotlin_1",
            showQuickToolsWidget = prefs[Keys.WIDGET_QUICK_TOOLS] ?: true,
            showRecentFilesWidget = prefs[Keys.WIDGET_RECENT_FILES] ?: true,
            showProjectsWidget = prefs[Keys.WIDGET_PROJECTS] ?: true,
            showSnippetsWidget = prefs[Keys.WIDGET_SNIPPETS] ?: true,
            showGitHubWidget = prefs[Keys.WIDGET_GITHUB] ?: true,
            showDailyChallengeWidget = prefs[Keys.WIDGET_DAILY_CHALLENGE] ?: true,
            showLearningWidget = prefs[Keys.WIDGET_LEARNING] ?: true,
            showResourcesWidget = prefs[Keys.WIDGET_RESOURCES] ?: true,
            completedDailyChallengeDate = prefs[Keys.COMPLETED_DAILY_DATE] ?: "",
            offlineModeChosen = prefs[Keys.OFFLINE_MODE_CHOSEN] ?: false,
            developerLevel = prefs[Keys.DEV_LEVEL] ?: "Intermediate",
            favoriteLanguages = prefs[Keys.FAV_LANGUAGES] ?: "Kotlin, TypeScript, Python",
            customDisplayName = prefs[Keys.CUSTOM_DISPLAY_NAME] ?: "",
            customUsername = prefs[Keys.CUSTOM_USERNAME] ?: ""
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentColor(accent: AccentColorOption) {
        dataStore.edit { it[Keys.ACCENT_COLOR] = accent.name }
    }

    suspend fun setEditorFontSize(sizeSp: Int) {
        dataStore.edit { it[Keys.EDITOR_FONT_SIZE] = sizeSp.coerceIn(11, 22) }
    }

    suspend fun setEditorTheme(theme: EditorThemeOption) {
        dataStore.edit { it[Keys.EDITOR_THEME] = theme.name }
    }

    suspend fun setAutoSaveEditor(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_SAVE_EDITOR] = enabled }
    }

    suspend fun setAiProvider(provider: AiProviderOption) {
        dataStore.edit { it[Keys.AI_PROVIDER] = provider.name }
    }

    suspend fun setGeminiModel(model: String) {
        dataStore.edit { it[Keys.GEMINI_MODEL] = model }
    }

    suspend fun setOpenRouterModel(model: String) {
        dataStore.edit { it[Keys.OPENROUTER_MODEL] = model }
    }

    suspend fun updateNotificationSetting(keyName: String, enabled: Boolean) {
        dataStore.edit { prefs ->
            when (keyName) {
                "learning" -> prefs[Keys.LEARNING_REMINDERS] = enabled
                "challenge" -> prefs[Keys.CHALLENGE_REMINDERS] = enabled
                "project" -> prefs[Keys.PROJECT_REMINDERS] = enabled
                "sync" -> prefs[Keys.SYNC_UPDATES] = enabled
                "news" -> prefs[Keys.DEV_NEWS] = enabled
            }
        }
    }

    suspend fun setLastLearningPosition(courseId: String, lessonId: String) {
        dataStore.edit {
            it[Keys.LAST_COURSE_ID] = courseId
            it[Keys.LAST_LESSON_ID] = lessonId
        }
    }

    suspend fun setDashboardWidgetVisibility(widgetKey: String, visible: Boolean) {
        dataStore.edit { prefs ->
            when (widgetKey) {
                "quick_tools" -> prefs[Keys.WIDGET_QUICK_TOOLS] = visible
                "recent_files" -> prefs[Keys.WIDGET_RECENT_FILES] = visible
                "projects" -> prefs[Keys.WIDGET_PROJECTS] = visible
                "snippets" -> prefs[Keys.WIDGET_SNIPPETS] = visible
                "github" -> prefs[Keys.WIDGET_GITHUB] = visible
                "challenge" -> prefs[Keys.WIDGET_DAILY_CHALLENGE] = visible
                "learning" -> prefs[Keys.WIDGET_LEARNING] = visible
                "resources" -> prefs[Keys.WIDGET_RESOURCES] = visible
            }
        }
    }

    suspend fun markDailyChallengeCompleted(dateStr: String) {
        dataStore.edit { it[Keys.COMPLETED_DAILY_DATE] = dateStr }
    }

    suspend fun setOfflineModeChosen(chosen: Boolean) {
        dataStore.edit { it[Keys.OFFLINE_MODE_CHOSEN] = chosen }
    }

    suspend fun updateLocalProfile(displayName: String, username: String, level: String, languages: String) {
        dataStore.edit {
            it[Keys.CUSTOM_DISPLAY_NAME] = displayName
            it[Keys.CUSTOM_USERNAME] = username
            it[Keys.DEV_LEVEL] = level
            it[Keys.FAV_LANGUAGES] = languages
        }
    }

    suspend fun setSandboxEndpoint(endpoint: String) {
        dataStore.edit { it[Keys.SANDBOX_ENDPOINT] = endpoint }
    }

    suspend fun clearAllPreferences() {
        dataStore.edit { it.clear() }
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val EDITOR_FONT_SIZE = intPreferencesKey("editor_font_size")
        val EDITOR_THEME = stringPreferencesKey("editor_theme")
        val AUTO_SAVE_EDITOR = booleanPreferencesKey("auto_save_editor")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val OPENROUTER_MODEL = stringPreferencesKey("openrouter_model")
        val LEARNING_REMINDERS = booleanPreferencesKey("learning_reminders")
        val CHALLENGE_REMINDERS = booleanPreferencesKey("challenge_reminders")
        val PROJECT_REMINDERS = booleanPreferencesKey("project_reminders")
        val SYNC_UPDATES = booleanPreferencesKey("sync_updates")
        val DEV_NEWS = booleanPreferencesKey("dev_news")
        val SUBSCRIPTION_TIER = stringPreferencesKey("subscription_tier")
        val SANDBOX_ENDPOINT = stringPreferencesKey("sandbox_endpoint")
        val LAST_COURSE_ID = stringPreferencesKey("last_course_id")
        val LAST_LESSON_ID = stringPreferencesKey("last_lesson_id")
        val WIDGET_QUICK_TOOLS = booleanPreferencesKey("widget_quick_tools")
        val WIDGET_RECENT_FILES = booleanPreferencesKey("widget_recent_files")
        val WIDGET_PROJECTS = booleanPreferencesKey("widget_projects")
        val WIDGET_SNIPPETS = booleanPreferencesKey("widget_snippets")
        val WIDGET_GITHUB = booleanPreferencesKey("widget_github")
        val WIDGET_DAILY_CHALLENGE = booleanPreferencesKey("widget_daily_challenge")
        val WIDGET_LEARNING = booleanPreferencesKey("widget_learning")
        val WIDGET_RESOURCES = booleanPreferencesKey("widget_resources")
        val COMPLETED_DAILY_DATE = stringPreferencesKey("completed_daily_date")
        val OFFLINE_MODE_CHOSEN = booleanPreferencesKey("offline_mode_chosen")
        val DEV_LEVEL = stringPreferencesKey("dev_level")
        val FAV_LANGUAGES = stringPreferencesKey("fav_languages")
        val CUSTOM_DISPLAY_NAME = stringPreferencesKey("custom_display_name")
        val CUSTOM_USERNAME = stringPreferencesKey("custom_username")
    }
}
