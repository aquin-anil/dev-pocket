package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CodeFileEntity::class,
        SnippetEntity::class,
        ProjectEntity::class,
        LearningProgressEntity::class,
        ApiCollectionEntity::class,
        ApiHistoryEntity::class,
        EnvVarEntity::class,
        AiSessionEntity::class,
        AiMessageEntity::class,
        NotificationEntity::class,
        FavoriteRepoEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DevPocketDatabase : RoomDatabase() {
    abstract fun codeFileDao(): CodeFileDao
    abstract fun snippetDao(): SnippetDao
    abstract fun projectDao(): ProjectDao
    abstract fun learningProgressDao(): LearningProgressDao
    abstract fun apiToolsDao(): ApiToolsDao
    abstract fun aiChatDao(): AiChatDao
    abstract fun notificationDao(): NotificationDao
    abstract fun favoriteRepoDao(): FavoriteRepoDao

    companion object {
        @Volatile
        private var INSTANCE: DevPocketDatabase? = null

        fun getInstance(context: Context): DevPocketDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DevPocketDatabase::class.java,
                    "devpocket.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
