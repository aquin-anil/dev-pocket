package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "code_files")
data class CodeFileEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String? = null,
    val name: String,
    val language: String,
    val content: String,
    val isOpenInTab: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "code_snippets")
data class SnippetEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString().replace("-", ""),
    val title: String,
    val description: String,
    val code: String,
    val language: String,
    val folder: String = "General",
    val tagsCsv: String = "",
    val favorite: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString().replace("-", ""),
    val name: String,
    val description: String,
    val language: String,
    val category: String,
    val notes: String = "",
    val status: String = "ACTIVE",
    val githubRepo: String? = null,
    val favorite: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "learning_progress")
data class LearningProgressEntity(
    @PrimaryKey val courseId: String,
    val completedLessonsCsv: String = "",
    val bookmarkedLessonsCsv: String = "",
    val lastLessonId: String = "",
    val quizScore: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "api_collections")
data class ApiCollectionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString().replace("-", ""),
    val collectionName: String = "Default",
    val name: String,
    val method: String,
    val url: String,
    val headersJson: String = "{}",
    val body: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "api_history")
data class ApiHistoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val method: String,
    val url: String,
    val statusCode: Int,
    val latencyMs: Long,
    val requestHeadersJson: String,
    val requestBody: String,
    val responseHeadersJson: String,
    val responseBody: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "env_variables")
data class EnvVarEntity(
    @PrimaryKey val keyName: String,
    val value: String,
    val enabled: Boolean = true
)

@Entity(tableName = "ai_sessions")
data class AiSessionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString().replace("-", ""),
    val title: String,
    val modelName: String,
    val preview: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val sessionId: String,
    val role: String, // "user" or "model"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_notifications")
data class NotificationEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val message: String,
    val category: String, // "LEARNING", "CHALLENGE", "PROJECT", "SYNC"
    val isRead: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_repos")
data class FavoriteRepoEntity(
    @PrimaryKey val fullName: String,
    val description: String,
    val language: String,
    val stars: Int,
    val htmlUrl: String,
    val savedAt: Long = System.currentTimeMillis()
)
