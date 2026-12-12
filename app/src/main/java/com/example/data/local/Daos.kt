package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CodeFileDao {
    @Query("SELECT * FROM code_files ORDER BY lastOpenedAt DESC")
    fun observeAllFiles(): Flow<List<CodeFileEntity>>

    @Query("SELECT * FROM code_files WHERE projectId = :projectId ORDER BY updatedAt DESC")
    fun observeFilesForProject(projectId: String): Flow<List<CodeFileEntity>>

    @Query("SELECT * FROM code_files WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CodeFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(file: CodeFileEntity)

    @Query("DELETE FROM code_files WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM code_files")
    suspend fun count(): Int
}

@Dao
interface SnippetDao {
    @Query("SELECT * FROM code_snippets ORDER BY favorite DESC, updatedAt DESC")
    fun observeAll(): Flow<List<SnippetEntity>>

    @Query("SELECT * FROM code_snippets")
    suspend fun getAllOnce(): List<SnippetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snippet: SnippetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(snippets: List<SnippetEntity>)

    @Query("DELETE FROM code_snippets WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM code_snippets")
    suspend fun deleteAll()
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY favorite DESC, updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects")
    suspend fun getAllOnce(): List<ProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM projects")
    suspend fun deleteAll()
}

@Dao
interface LearningProgressDao {
    @Query("SELECT * FROM learning_progress")
    fun observeAll(): Flow<List<LearningProgressEntity>>

    @Query("SELECT * FROM learning_progress WHERE courseId = :courseId LIMIT 1")
    suspend fun getForCourse(courseId: String): LearningProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: LearningProgressEntity)

    @Query("DELETE FROM learning_progress")
    suspend fun deleteAll()
}

@Dao
interface ApiToolsDao {
    @Query("SELECT * FROM api_collections ORDER BY updatedAt DESC")
    fun observeCollections(): Flow<List<ApiCollectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollectionItem(item: ApiCollectionEntity)

    @Query("DELETE FROM api_collections WHERE id = :id")
    suspend fun deleteCollectionItem(id: String)

    @Query("SELECT * FROM api_history ORDER BY timestamp DESC LIMIT 100")
    fun observeHistory(): Flow<List<ApiHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: ApiHistoryEntity)

    @Query("DELETE FROM api_history")
    suspend fun clearHistory()

    @Query("SELECT * FROM env_variables ORDER BY keyName ASC")
    fun observeEnvVars(): Flow<List<EnvVarEntity>>

    @Query("SELECT * FROM env_variables WHERE enabled = 1")
    suspend fun getEnabledEnvVars(): List<EnvVarEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEnvVar(envVar: EnvVarEntity)

    @Query("DELETE FROM env_variables WHERE keyName = :keyName")
    suspend fun deleteEnvVar(keyName: String)
}

@Dao
interface AiChatDao {
    @Query("SELECT * FROM ai_sessions ORDER BY updatedAt DESC")
    fun observeSessions(): Flow<List<AiSessionEntity>>

    @Query("SELECT * FROM ai_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun observeMessages(sessionId: String): Flow<List<AiMessageEntity>>

    @Query("SELECT * FROM ai_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getMessagesOnce(sessionId: String): List<AiMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: AiSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: AiMessageEntity)

    @Query("DELETE FROM ai_messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: String)

    @Query("DELETE FROM ai_messages WHERE sessionId = :sessionId")
    suspend fun deleteMessagesForSession(sessionId: String)

    @Query("DELETE FROM ai_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM app_notifications ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: NotificationEntity)

    @Query("UPDATE app_notifications SET isRead = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM app_notifications")
    suspend fun clearAll()
}

@Dao
interface FavoriteRepoDao {
    @Query("SELECT * FROM favorite_repos ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<FavoriteRepoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(repo: FavoriteRepoEntity)

    @Query("DELETE FROM favorite_repos WHERE fullName = :fullName")
    suspend fun deleteByName(fullName: String)
}
